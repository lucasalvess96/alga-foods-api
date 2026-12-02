package org.estudos.algafoods.minio;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.estudos.algafoods.excecao.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Service
public class MinioStorageService {

    private final MinioClient client;
    private final MinioProperties properties;

    public MinioStorageService(MinioClient client, MinioProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public String enviar(MultipartFile arquivo) {
        long tamanhoMaximo = 5 * 1024 * 1024;
        ImagemValidator.validar(arquivo, tamanhoMaximo);
        String contentType = arquivo.getContentType();
        String chave = "produtos/" + UUID.randomUUID();
        try (InputStream stream = arquivo.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(properties.bucket()).object(chave)
                    .stream(stream, arquivo.getSize(), -1L)
                    .contentType(contentType).build());
            return chave;
        } catch (Exception exception) {
            try {
                excluir(chave);
            } catch (RuntimeException limpeza) {
                exception.addSuppressed(limpeza);
            }
            throw new ResourceNotFoundException("Nao foi possivel enviar a imagem ao MinIO", exception);
        }
    }

    public InputStream recuperar(String chave) {
        validarChave(chave);
        try {
            return client.getObject(GetObjectArgs.builder()
                    .bucket(properties.bucket()).object(chave).build());
        } catch (Exception exception) {
            throw new ResourceNotFoundException("Nao foi possivel recuperar a imagem do MinIO", exception);
        }
    }

    public void excluir(String chave) {
        validarChave(chave);
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.bucket()).object(chave).build());
        } catch (Exception exception) {
            throw new ResourceNotFoundException("Nao foi possivel excluir a imagem do MinIO", exception);
        }
    }

    private void validarChave(String chave) {
        if (chave == null || chave.isBlank()) {
            throw new ResourceNotFoundException("A chave do arquivo deve ser informada");
        }
    }
}
