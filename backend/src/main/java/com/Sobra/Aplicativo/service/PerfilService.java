package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Validacao;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.config.SobraProperties;
import com.Sobra.Aplicativo.dominio.Nomes;
import com.Sobra.Aplicativo.dto.PerfilDtos.ExcluirContaRequest;
import com.Sobra.Aplicativo.dto.PerfilDtos.NotificacoesRequest;
import com.Sobra.Aplicativo.dto.PerfilDtos.NotificacoesResposta;
import com.Sobra.Aplicativo.dto.PerfilDtos.PerfilResposta;
import com.Sobra.Aplicativo.model.Usuario;
import com.Sobra.Aplicativo.repository.UsuarioRepository;
import com.Sobra.Aplicativo.seguranca.LimiteTaxa;
import com.Sobra.Aplicativo.seguranca.SenhaHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/** OP-20 e OP-21 · RF-20 e RF-21, e excluir conta (LGPD, RNF-10). */
@Service
public class PerfilService {

    private final UsuarioRepository usuarios;
    private final Relogio relogio;
    private final SenhaHasher senhas;
    private final LimiteTaxa limiteTaxa;
    private final EnvioEmail email;
    private final SobraProperties props;

    public PerfilService(UsuarioRepository usuarios, Relogio relogio, SenhaHasher senhas, LimiteTaxa limiteTaxa,
                         EnvioEmail email, SobraProperties props) {
        this.usuarios = usuarios;
        this.relogio = relogio;
        this.senhas = senhas;
        this.limiteTaxa = limiteTaxa;
        this.email = email;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public PerfilResposta perfil(Long usuarioId) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(ErroApi::naoAutenticado);   // Q6
        return new PerfilResposta(u.getNomeCompleto(), u.getEmail(), Nomes.iniciais(u.getNomeCompleto()),
                u.getAvatarUrl(), u.isNotificacoesAtivas());
    }

    /** Idempotente: repetir com o mesmo valor não dá erro. */
    @Transactional
    public NotificacoesResposta alterarNotificacoes(Long usuarioId, NotificacoesRequest req) {
        Validacao v = new Validacao();
        Boolean ativas = v.booleano("notificacoes_ativas", req == null ? null : req.notificacoesAtivas());
        v.lancarSeHouver();
        Usuario u = usuarios.findById(usuarioId).orElseThrow(ErroApi::naoAutenticado);
        if (u.isNotificacoesAtivas() != ativas) {
            u.setNotificacoesAtivas(ativas);
            u.setAtualizadoEm(relogio.agora()); // P-10
        }
        return new NotificacoesResposta(u.isNotificacoesAtivas());
    }

    /**
     * Exclui a conta de vez. Pede a senha de novo para um celular esquecido desbloqueado
     * não bastar para apagar tudo. Apagar a linha de usuario leva junto, pelo ON DELETE CASCADE
     * do V001: renda, orçamentos, despesas, objetivos (e os aportes deles), simulações,
     * sessões (o token deixa de valer na hora) e pedidos de recuperação de senha.
     */
    @Transactional
    public void excluirConta(Long usuarioId, ExcluirContaRequest req) {
        Validacao v = new Validacao();
        String senha = v.presente("senha", req == null ? null : req.senha());
        v.lancarSeHouver();

        // Mesmo limite do login por e-mail: quem tem só o token não pode ficar chutando a senha.
        var lt = props.getLimiteTaxa();
        limiteTaxa.consumir("excluir-conta:" + usuarioId, lt.getLoginPorEmail(),
                Duration.ofMinutes(lt.getLoginJanelaMinutos()));

        Usuario u = usuarios.findById(usuarioId).orElseThrow(ErroApi::naoAutenticado);
        if (!senhas.confere(senha, u.getSenhaHash())) {
            throw ErroApi.senhaIncorreta();
        }
        String emailDoUsuario = u.getEmail();
        usuarios.delete(u);
        usuarios.flush(); // o DELETE (e as cascatas) vai ao banco agora, dentro da transação
        email.enviar(emailDoUsuario, "Sobra: sua conta foi excluída",
                "A sua conta Sobra e todos os dados dela foram apagados. Obrigado por usar o Sobra!");
    }
}
