package org.estudos.algafoods.minio;

import com.lib.security_exception.ValidationException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.util.Set;

public final class ImagemValidator {

    private ImagemValidator() {
    }

    public static void validar(MultipartFile arquivo, long tamanhoMaximo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ValidationException("O arquivo deve conter dados");
        }
        if (arquivo.getSize() > tamanhoMaximo) {
            throw new ValidationException("A imagem excede o limite de " + tamanhoMaximo + " bytes");
        }
        String tipo = arquivo.getContentType();
        if (!Set.of("image/png", "image/jpeg").contains(tipo == null ? "" : tipo)) {
            throw new ValidationException("A imagem deve ser JPEG ou PNG");
        }
        try (var stream = arquivo.getInputStream(); var imagem = new MemoryCacheImageInputStream(stream)) {
            var leitores = ImageIO.getImageReaders(imagem);
            if (!leitores.hasNext()) {
                throw new ValidationException("O conteudo do arquivo nao e uma imagem valida");
            }
            var leitor = leitores.next();
            try {
                leitor.setInput(imagem, true, true);
                String formato = leitor.getFormatName();
                String esperado = tipo.equals("image/png") ? "png" : "JPEG";
                if (!esperado.equalsIgnoreCase(formato)) {
                    throw new ValidationException("O formato da imagem difere do Content-Type informado");
                }
                if ((long) leitor.getWidth(0) * leitor.getHeight(0) > 25_000_000L) {
                    throw new ValidationException("A imagem deve ter no maximo 25 megapixels");
                }
                if (leitor.read(0) == null) {
                    throw new ValidationException("A imagem nao pode ser decodificada");
                }
            } finally {
                leitor.dispose();
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw new ValidationException("Nao foi possivel ler uma imagem valida", exception);
        }
    }
}
