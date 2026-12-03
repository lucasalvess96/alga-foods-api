package org.estudos.algafoods.storage;

import com.lib.security_exception.ValidationException;
import org.estudos.algafoods.minio.ImagemValidator;
import org.estudos.algafoods.suporte.DadosTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;

class ImagemValidatorTest {
    private MockMultipartFile imagem;

    @BeforeEach
    void setUp() {
        imagem = DadosTeste.imagemProduto();
    }

    @Test
    @DisplayName("Deve aceitar PNG no limite e rejeitar um byte acima")
    void tamanho() {
        long limite = imagem.getSize();

        assertDoesNotThrow(() -> ImagemValidator.validar(imagem, limite));

        assertThrows(ValidationException.class, () -> ImagemValidator.validar(imagem, limite - 1));
    }

    @Test
    @DisplayName("Deve rejeitar conteudo falso mesmo com MIME e extensao de imagem")
    void falso() {
        var falso = new MockMultipartFile("arquivo", "foto.png", "image/png", new byte[]{1, 2, 3});

        var erro = assertThrows(ValidationException.class, () -> ImagemValidator.validar(falso, 500));

        assertEquals("O conteudo do arquivo nao e uma imagem valida", erro.getMessage());
    }

    @Test
    @DisplayName("Deve rejeitar MIME divergente do conteudo")
    void divergente() throws Exception {
        var falso = new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", imagem.getBytes());

        var erro = assertThrows(ValidationException.class, () -> ImagemValidator.validar(falso, 500));

        assertEquals("O formato da imagem difere do Content-Type informado", erro.getMessage());
    }

    @Test
    @DisplayName("Deve rejeitar SVG e arquivo ausente")
    void formato() {
        var svg = new MockMultipartFile("arquivo", "foto.svg", "image/svg+xml", "<svg/>".getBytes());

        assertThrows(ValidationException.class, () -> ImagemValidator.validar(svg, 500));

        assertThrows(ValidationException.class, () -> ImagemValidator.validar(null, 500));
    }
}
