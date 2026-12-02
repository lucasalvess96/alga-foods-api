package org.estudos.algafoods.storage;

import io.minio.*;
import org.estudos.algafoods.minio.MinioProperties;
import org.estudos.algafoods.minio.MinioStorageService;
import org.estudos.algafoods.excecao.ResourceNotFoundException;
import org.estudos.algafoods.suporte.DadosTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinioStorageServiceTest {
    @Mock
    private MinioClient client;
    @Mock
    private MinioProperties properties;
    @InjectMocks
    private MinioStorageService service;
    private MockMultipartFile imagem;

    @BeforeEach
    void setUp() {
        imagem = DadosTeste.imagemProduto();
    }

    @Test
    @DisplayName("Deve enviar imagens com chaves unicas e preservar tipo e tamanho")
    void enviar() throws Exception {
        when(properties.bucket()).thenReturn("alga-foods");

        String primeira = service.enviar(imagem);
        String segunda = service.enviar(imagem);

        var args = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(client, times(2)).putObject(args.capture());
        assertEquals("alga-foods", args.getValue().bucket());
        assertEquals(segunda, args.getValue().object());
        assertEquals(imagem.getSize(), args.getValue().objectSize());
        assertEquals("image/png", args.getValue().contentType().toString());
        assertEquals(primeira, "produtos/" + UUID.fromString(primeira.substring(9)));
        assertEquals(false, primeira.equals(segunda));
    }

    @Test
    @DisplayName("Deve recuperar o stream pela chave e bucket")
    void recuperar() throws Exception {
        when(properties.bucket()).thenReturn("alga-foods");
        var resposta = mock(GetObjectResponse.class);
        when(client.getObject(any(GetObjectArgs.class))).thenReturn(resposta);

        var resultado = service.recuperar("produtos/chave");

        assertEquals(resposta, resultado);
        var args = ArgumentCaptor.forClass(GetObjectArgs.class);
        verify(client).getObject(args.capture());
        assertEquals("alga-foods", args.getValue().bucket());
        assertEquals("produtos/chave", args.getValue().object());
    }

    @Test
    @DisplayName("Deve excluir apenas a chave solicitada")
    void excluir() throws Exception {
        when(properties.bucket()).thenReturn("alga-foods");

        service.excluir("produtos/chave");

        var args = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(client).removeObject(args.capture());
        assertEquals("alga-foods", args.getValue().bucket());
        assertEquals("produtos/chave", args.getValue().object());
    }

    @Test
    @DisplayName("Deve rejeitar arquivos vazios, tipo invalido e chaves ausentes")
    void entradasInvalidas() {
        var vazio = new MockMultipartFile("arquivo", new byte[0]);
        var texto = new MockMultipartFile("arquivo", "a.txt", "text/plain", new byte[]{1});

        assertThrows(ResourceNotFoundException.class, () -> service.enviar(vazio));
        assertThrows(ResourceNotFoundException.class, () -> service.enviar(texto));
        assertThrows(ResourceNotFoundException.class, () -> service.recuperar(" "));
        assertThrows(ResourceNotFoundException.class, () -> service.excluir(null));

        verifyNoInteractions(client);
    }

    @Test
    @DisplayName("Deve preservar a causa das falhas do MinIO")
    void falhas() throws Exception {
        when(properties.bucket()).thenReturn("alga-foods");
        var causa = new IllegalStateException("indisponivel");
        when(client.putObject(any(PutObjectArgs.class))).thenThrow(causa);
        when(client.getObject(any(GetObjectArgs.class))).thenThrow(causa);
        doThrow(causa).when(client).removeObject(any(RemoveObjectArgs.class));

        var envio = assertThrows(ResourceNotFoundException.class, () -> service.enviar(imagem));
        var leitura = assertThrows(ResourceNotFoundException.class, () -> service.recuperar("produtos/chave"));
        var exclusao = assertThrows(ResourceNotFoundException.class, () -> service.excluir("produtos/chave"));

        assertEquals(causa, envio.getCause());
        assertEquals(causa, leitura.getCause());
        assertEquals(causa, exclusao.getCause());
    }
}
