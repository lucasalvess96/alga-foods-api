# Exce??es compartilhadas

A API usa com.lib:security-exception:0.0.1-SNAPSHOT, no pacote com.lib.security_exception. O HandleErro ? registrado automaticamente.

Antes de compilar a API em uma m?quina nova, execute na pasta da biblioteca security-exception: ./mvnw.cmd clean install. Depois execute ./mvnw.cmd test na API.

Para build Docker, execute docker/prepare-security-lib.ps1 e docker/prepare-security-exception.ps1 antes de docker build.

A extra??o preserva o JSON e os status existentes: Bean Validation retorna 400; ValidationException retorna 404 pelo HandleErro. Os dois construtores continuam dispon?veis. A biblioteca n?o depende da security-lib nem da API.
