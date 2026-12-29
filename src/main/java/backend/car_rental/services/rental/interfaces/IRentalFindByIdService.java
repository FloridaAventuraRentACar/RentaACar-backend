package backend.car_rental.services.rental.interfaces;

import backend.car_rental.entities.Rental;

public interface IRentalFindByIdService {

    Rental findByIdOrThrowException(Long id);
}
