package com.booklify.repository;

import com.booklify.domain.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address,Long> {

    // Postal codes and street/suburb are not unique: take the first match instead of failing on duplicates
    Optional<Address> findFirstByPostalCode(String postalCode);

    List<Address> findByCity(String city);

    List<Address> findByCountryAndProvince(String country, String province);

    Optional<Address> findFirstByStreetAndSuburb(String street, String suburb);

}
