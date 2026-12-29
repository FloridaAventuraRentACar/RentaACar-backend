package backend.car_rental.services.cloudinary.interfaces;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import backend.car_rental.services.cloudinary.UploadedFile;

public interface ICloudinaryService {

    List<UploadedFile> upload(List<MultipartFile> files);

    void delete(List<UploadedFile> files);
}
