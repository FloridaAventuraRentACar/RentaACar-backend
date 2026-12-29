package backend.car_rental.mapper;

import java.util.ArrayList;
import java.util.List;

import backend.car_rental.dto.rental.CreateRentalDto;
import backend.car_rental.dto.rental.CurrentRentalsResponseDto;
import backend.car_rental.dto.rental.ResponseRentalDto;
import backend.car_rental.dto.rental.UpdateRentalDto;
import backend.car_rental.entities.Car;
import backend.car_rental.entities.Client;
import backend.car_rental.entities.Rental;

public class RentalMapper {
    
    public static Rental toEntity(CreateRentalDto rentalDto, Car car,   List<Client> clients) {
        return Rental.builder()
            .car(car)
            .clients(clients)
            .start(rentalDto.getStart())
            .end(rentalDto.getEnd())
            .pickupLocation(rentalDto.getPickupLocation())
            .returnLocation(rentalDto.getReturnLocation())
            .insurance(rentalDto.getInsurance())
            .babySeat(rentalDto.getBabySeat())
            .travelLocations(rentalDto.getTravelLocations())
            .gasTank(rentalDto.getGasTank())
            .notes(rentalDto.getNotes())
            .build();
    }    

    public static ResponseRentalDto toDto(Rental rental) {
        return ResponseRentalDto.builder()
            .id(rental.getId())
            .start(rental.getStart())
            .end(rental.getEnd())
            .pickupLocation(rental.getPickupLocation())
            .returnLocation(rental.getReturnLocation())
            .carId(rental.getCar().getId())
            .carName(rental.getCar().getBrand() + " " + rental.getCar().getModel())
            .clients(ClientMapper.toDtoList(rental.getClients()))
            .totalPrice(rental.getTotalPrice())
            .daysRented(rental.getDaysRented())
            .insurance(rental.getInsurance())
            .babySeat(rental.getBabySeat())
            .travelLocations(rental.getTravelLocations())
            .gasTank(rental.getGasTank())
            .notes(rental.getNotes())
            .files(rental.getFiles() == null ? List.of() : rental.getFiles())
            .build();
    }

    public static List<ResponseRentalDto> toDtoList(List<Rental> rentals) {
        return rentals
            .stream()
            .map(RentalMapper::toDto)
            .toList();
    }
    
    public static CurrentRentalsResponseDto toCurrentRentalDto(Rental rental) {
        return CurrentRentalsResponseDto.builder()
            .id(rental.getId())
            .carId(rental.getCar().getId()) 
            .carName(rental.getCar().getBrand() + " " + rental.getCar().getModel())
            .clientName(rental.getClients().get(0).getName() + " " + rental.getClients().get(0).getSurname())
            .start(rental.getStart().toLocalDate())
            .end(rental.getEnd().toLocalDate())
            .totalPrice(rental.getTotalPrice())
            .build();
    }

    public static List<CurrentRentalsResponseDto> toCurrentRentalDtoList(List<Rental> rentals) {
        return rentals
            .stream()
            .map(RentalMapper::toCurrentRentalDto)
            .toList();
    }

    public static Rental toUpdateModel(Long id, UpdateRentalDto rentalDto, Car car, List<Client> clients, List<String> files) {

        return Rental.builder()
            .id(id)
            .car(car)
            .clients(clients)
            .start(rentalDto.getStart())
            .end(rentalDto.getEnd())
            .pickupLocation(rentalDto.getPickupLocation())
            .returnLocation(rentalDto.getReturnLocation())
            .insurance(rentalDto.getInsurance())
            .babySeat(rentalDto.getBabySeat())
            .travelLocations(rentalDto.getTravelLocations())
            .gasTank(rentalDto.getGasTank())
            .notes(rentalDto.getNotes())
            .files(files == null ? new ArrayList<>() : new ArrayList<>(files))
            .build();
    }

}
