# Regras do R8 para a versão release (o que NÃO pode ser renomeado ou removido).
#
# O app não usa reflexão nem bibliotecas de JSON com anotações: org.json já vem no Android,
# e Compose, Navigation e WorkManager trazem as próprias regras (consumer rules).

# Os nomes das constantes de enum (Achievement, PerdidinhoScreen, ...) aparecem em chaves salvas
# no aparelho (SharedPreferences). Mantê-los garante que nada mude de nome entre versões.
-keepclassmembers enum com.unasp.sobra.** {
    <fields>;
}

# Mantém número de linha nos relatórios de erro do Play Console (o mapping.txt traduz os nomes).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
