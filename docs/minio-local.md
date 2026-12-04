# MinIO local

O Compose inicia o MinIO com volume persistente e cria o bucket privado
`alga-foods`. O servico `minio-init` deve terminar com codigo 0.
As portas sao publicadas apenas na maquina local.

As imagens sao compiladas a partir dos modulos oficiais `github.com/minio/minio`
e `github.com/minio/mc`, em versoes fixadas no Dockerfile. A primeira execucao
precisa de internet e demora mais para baixar e compilar as dependencias.
Contexto da compilacao: apenas `docker/minio`, sem acesso ao `.env` do projeto.
O repositorio Community do servidor foi arquivado em 2026; esta configuracao
destina-se ao desenvolvimento local. Antes de producao, reavalie uma distribuicao
com manutencao ativa. Fonte: https://github.com/minio/minio

## Configuracao

Adicione ao `.env` da raiz as variaveis de `.env.example`, sem substituir
as variaveis que ja existirem. Defina uma senha com pelo menos 8 caracteres.
O `.env` nao deve ser versionado.

```powershell
docker compose up -d minio minio-init
docker compose ps -a
docker compose logs minio-init
```

- API de objetos: http://localhost:9000
- Console: http://localhost:9001
- Login: valores de `MINIO_ACCESS_KEY` e `MINIO_SECRET_KEY` do `.env`.

O Compose le o `.env` automaticamente. O Spring Boot nao carrega esse arquivo
automaticamente: configure as mesmas variaveis no ambiente de execucao da IDE
ou do processo Java. As propriedades estao em `app.storage.minio` no
`application.yml`. O cliente Java usa essas propriedades e exige credenciais
nao vazias ao iniciar a aplicacao.

Se a API estiver em outro container da mesma rede, seu endpoint sera
`http://minio:9000`, em vez de `http://localhost:9000`.

## Persistencia e verificacao

Os arquivos ficam no volume Docker `minio-data` do projeto. Parar e recriar
os containers com `docker compose down` e `docker compose up -d minio minio-init` preserva
esse volume. O volume nao substitui um backup.

Para verificar a disponibilidade:

```powershell
Invoke-WebRequest http://localhost:9000/minio/health/live -UseBasicParsing
```

O bucket permanece privado. As credenciais administrativas usadas aqui
sao para desenvolvimento local.

## Servico Java

`MinioStorageService` disponibiliza `enviar(MultipartFile)`, `recuperar(chave)`
e `excluir(chave)`. O envio aceita JPEG e PNG nao vazios, de ate 5 MiB e
25 megapixels, e retorna uma chave `produtos/<UUID>`, independente do nome original.
O conteudo e decodificado com ImageIO e deve corresponder ao Content-Type.
`IMAGEM_TAMANHO_MAXIMO` configura o limite em bytes no servico e no multipart;
`IMAGEM_REQUISICAO_TAMANHO_MAXIMO` limita a requisicao inteira (padrao 6 MiB),
incluindo os campos e cabecalhos. Ao aumentar o limite do arquivo, ajuste ambos.
Persista o retorno em `FotoProduto.chaveObjeto` para as operacoes posteriores.
O chamador deve fechar o InputStream de recuperacao com try-with-resources.
Falhas de armazenamento geram `ValidationException`, preservando a causa.
O bucket deve existir antes das operacoes; execute o `minio-init` do Compose.
O armazenamento e usado por `FotoProdutoService` para persistir os metadados.

## Cadastro e atualizacao de foto

Rota: `/api/restaurantes/{restauranteId}/produtos/{produtoId}/foto`.
Envie `multipart/form-data` com o campo obrigatorio `arquivo` e o campo
opcional `descricao` (ate 255 caracteres).

- `POST`: adiciona a primeira foto, retorna 201 e os metadados. Se ja existir
  foto, retorna 409 e exige o uso de PUT.
- `PUT`: substitui uma foto existente e retorna 200 com os metadados.
  Produto fora do restaurante ou foto inexistente geram ResourceNotFoundException,
  atualmente mapeada pelo projeto para 400.

Use os IDs de produtos retornados no cadastro do restaurante. A API valida o
vinculo com o restaurante e bloqueia a linha do produto durante a gravacao para
serializar alteracoes concorrentes. A imagem anterior e removida somente apos
o commit; em rollback, o novo objeto e removido. A limpeza tenta excluir ate
tres vezes. Se todas falharem, registra a chave no log para reconciliacao.
Se o upload falhar, tenta excluir a chave gerada, pois a resposta pode ter sido
perdida depois da gravacao no MinIO. Uma falha nessa exclusao e preservada
como excecao suprimida na causa original.
Se o resultado da transacao for desconhecido, preserva ambos os objetos e
registra suas chaves para reconciliacao, evitando excluir a imagem em uso.
Nao ha transacao distribuida nem fila persistente de retentativas; queda do
processo entre upload e commit pode deixar objetos orfaos para reconciliacao.

Referencia do SDK: https://minio-java.min.io/io/minio/MinioClient.html

## API no Docker

O Dockerfile usa Java 21, conforme o pom.xml. Antes do primeiro build, prepare
a biblioteca privada que ja deve estar instalada no Maven local:

```powershell
./docker/prepare-security-lib.ps1
docker compose build alga-foods
docker compose up -d
```

Para outro repositorio Maven, passe `-Repository C:/caminho/repository` ao script.
Os arquivos copiados para `docker/security-lib` sao ignorados pelo Git.
Repita a preparacao e o build quando atualizar a biblioteca.

A API publica a porta 8080 e ativa o perfil `dev`. O SQL Server deve aceitar
conexoes em `host.docker.internal:1433` (maquina host). Para outro servidor,
defina `SPRING_DATASOURCE_URL` no `.env`. A API usa as credenciais de banco
configuradas no application.yml. O Flyway executa as migrations ao iniciar.
O endpoint interno do MinIO e `http://minio:9000`.
