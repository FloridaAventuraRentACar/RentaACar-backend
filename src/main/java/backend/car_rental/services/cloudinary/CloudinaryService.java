package backend.car_rental.services.cloudinary;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;

import backend.car_rental.exceptions.BadRequestException;
import backend.car_rental.exceptions.InternalServerException;
import backend.car_rental.services.cloudinary.interfaces.ICloudinaryService;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CloudinaryService implements ICloudinaryService {

    private static final String API_BASE_URL = "https://api.cloudinary.com/v1_1/";
    static final int MAX_FILES = 5;
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "heic", "heif",
            "pdf", "doc", "docx", "xls", "xlsx", "txt");

    private final RestTemplate restTemplate = new RestTemplate();
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public CloudinaryService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public List<UploadedFile> upload(List<MultipartFile> files) {
        List<MultipartFile> toUpload = normalize(files);
        if (toUpload.isEmpty()) {
            return List.of();
        }

        ensureConfigured();

        List<UploadedFile> uploaded = new ArrayList<>();
        try {
            for (MultipartFile file : toUpload) {
                uploaded.add(uploadOne(file));
            }
            return uploaded;
        } catch (RuntimeException ex) {
            delete(uploaded);
            throw ex;
        }
    }

    @Override
    public void delete(List<UploadedFile> files) {
        if (files == null || files.isEmpty() || !isConfigured()) {
            return;
        }

        for (UploadedFile file : files) {
            try {
                destroy(file);
            } catch (RuntimeException ex) {
                log.warn("No se pudo eliminar el archivo {} de Cloudinary: {}", file.publicId(), ex.getMessage());
            }
        }
    }

    private List<MultipartFile> normalize(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }

        List<MultipartFile> present = files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (present.size() > MAX_FILES) {
            throw new BadRequestException("Se pueden adjuntar como maximo " + MAX_FILES + " archivos");
        }

        for (MultipartFile file : present) {
            if (file.getSize() > MAX_FILE_SIZE) {
                throw new BadRequestException("Cada archivo puede pesar como maximo 10MB");
            }
            extensionOf(file);
        }

        return present;
    }

    private UploadedFile uploadOne(MultipartFile file) {
        String extension = extensionOf(file);
        String publicId = "rentals/" + UUID.randomUUID() + "." + extension;
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);

        Map<String, String> paramsToSign = new TreeMap<>();
        paramsToSign.put("public_id", publicId);
        paramsToSign.put("timestamp", timestamp);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new NamedByteArrayResource(bytesOf(file), filenameOf(file, extension)));
        body.add("api_key", apiKey);
        body.add("timestamp", timestamp);
        body.add("public_id", publicId);
        body.add("signature", sign(paramsToSign));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        String url = API_BASE_URL + cloudName + "/auto/upload";

        try {
            JsonNode response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
            if (response == null || response.path("secure_url").asText().isBlank()) {
                throw new InternalServerException("No se pudo subir el archivo a Cloudinary");
            }

            String resourceType = response.path("resource_type").asText("raw");
            return new UploadedFile(response.path("secure_url").asText(), response.path("public_id").asText(publicId),
                    resourceType);
        } catch (HttpStatusCodeException ex) {
            log.error("Cloudinary rechazo la subida: {}", ex.getResponseBodyAsString());
            throw new InternalServerException("No se pudo subir el archivo a Cloudinary");
        } catch (RestClientException ex) {
            log.error("Error de comunicacion con Cloudinary: {}", ex.getMessage());
            throw new InternalServerException("No se pudo subir el archivo a Cloudinary");
        }
    }

    private void destroy(UploadedFile file) {
        String resourceType = file.resourceType() == null || file.resourceType().isBlank()
                ? "raw"
                : file.resourceType();
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);

        Map<String, String> paramsToSign = new TreeMap<>();
        paramsToSign.put("public_id", file.publicId());
        paramsToSign.put("timestamp", timestamp);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("public_id", file.publicId());
        body.add("api_key", apiKey);
        body.add("timestamp", timestamp);
        body.add("signature", sign(paramsToSign));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String url = API_BASE_URL + cloudName + "/" + resourceType + "/destroy";
        restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private String sign(Map<String, String> params) {
        String toSign = params.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .reduce((left, right) -> left + "&" + right)
                .orElse("") + apiSecret;

        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(toSign.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new InternalServerException("No se pudo firmar la peticion a Cloudinary");
        }
    }

    private byte[] bytesOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new InternalServerException("No se pudo leer el archivo");
        }
    }

    private String extensionOf(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || !name.contains(".")) {
            throw new BadRequestException("El archivo debe tener una extension valida");
        }

        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("El tipo de archivo ." + extension + " no esta permitido");
        }
        return extension;
    }

    private String filenameOf(MultipartFile file, String extension) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "archivo." + extension;
        }
        return name;
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new InternalServerException("Cloudinary no esta configurado");
        }
    }

    private boolean isConfigured() {
        return cloudName != null && !cloudName.isBlank()
                && apiKey != null && !apiKey.isBlank()
                && apiSecret != null && !apiSecret.isBlank();
    }

    private static final class NamedByteArrayResource extends ByteArrayResource {

        private final String filename;

        private NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
