package backend.car_rental.services.rental.interfaces;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import backend.car_rental.dto.rental.CreateRentalDto;
import backend.car_rental.dto.rental.ResponseRentalDto;

public interface ISaveRentalService {

    ResponseRentalDto save(CreateRentalDto rentalDto, List<MultipartFile> files);

}
