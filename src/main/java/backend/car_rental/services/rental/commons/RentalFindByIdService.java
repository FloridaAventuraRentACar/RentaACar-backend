package backend.car_rental.services.rental.commons;

import org.springframework.stereotype.Service;

import backend.car_rental.entities.Rental;
import backend.car_rental.exceptions.NotFoundException;
import backend.car_rental.repositories.IRentalRepository;
import backend.car_rental.services.rental.interfaces.IRentalFindByIdService;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class RentalFindByIdService implements IRentalFindByIdService {

    private final IRentalRepository rentalRepository;

    @Override
    public Rental findByIdOrThrowException(Long id) {
        return rentalRepository.findById(id).orElseThrow(
            () -> new NotFoundException("Rental with id " + id + " not found")
        );
    }
}
