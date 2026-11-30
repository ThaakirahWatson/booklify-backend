package com.booklify.service.impl;

import com.booklify.domain.Address;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AddressServiceTest {

    @Autowired
    private AddressService addressService;
    private Address address1;
    private String postalCode;

    @BeforeEach
    void setUp() {
        // Addresses are looked up by postal code, so every test gets its own unique one;
        // otherwise rows left behind by another test would make the lookup ambiguous.
        postalCode = "8001-" + UUID.randomUUID();
        address1 = new Address.Builder()
                .setStreet("Buitenkant")
                .setCity("Cape Town")
                .setPostalCode(postalCode)
                .setProvince("Western Cape")
                .setCountry("South Africa")
                .build();
    }


    @Test
    void save() {
        Address saved = addressService.save(address1);
        assertNotNull(saved);
        assertNotNull(saved.getUnitNumber());
        assertEquals("Buitenkant", saved.getStreet());
        assertEquals("South Africa", saved.getCountry());
        assertEquals(postalCode, saved.getPostalCode());
        System.out.println("Saved: " + saved);
    }

    @Test
    void findById() {
        addressService.save(address1);
        Address found = addressService.findById(postalCode);
        assertNotNull(found);
        assertEquals("Buitenkant", found.getStreet());
        System.out.println("Found: " + found);
    }

    @Test
    void update() {
        Address saved = addressService.save(address1);
        Address updated = new Address.Builder().copy(saved)
                .setStreet("Updated Street")
                .build();

        Address result = addressService.update(updated);
        assertNotNull(result);
        assertEquals(saved.getUnitNumber(), result.getUnitNumber());
        assertEquals("Updated Street", result.getStreet());
        assertEquals("Updated Street", addressService.findById(postalCode).getStreet());
        System.out.println("Updated: " + result);
    }

    @Test
    void deleteById() {
        Address saved = addressService.save(address1);

        assertTrue(addressService.deleteById(saved.getPostalCode()));

        Address deleted = addressService.findById(saved.getPostalCode());
        assertNull(deleted);
        System.out.println("Deleted address with postal code: " + saved.getPostalCode());
    }

    @Test
    void deleteById_whenPostalCodeUnknown_returnsFalse() {
        assertFalse(addressService.deleteById("no-such-" + UUID.randomUUID()));
    }

    @Test
    void getAll() {
        Address saved = addressService.save(address1);
        List<Address> all = addressService.getAll();
        assertTrue(all.stream().anyMatch(a -> a.getUnitNumber().equals(saved.getUnitNumber())));
        System.out.println("All addresses: " + all);
    }

    @Test
    void deleteAll() {
        addressService.save(address1);
        addressService.deleteAll();
        List<Address> all = addressService.getAll();
        assertTrue(all.isEmpty());
        System.out.println("All addresses deleted");
    }

    @Test
    void duplicatePostalCode_findAndDeleteDoNotFail() {
        // Postal codes are not unique (several addresses in one area)
        Address first = addressService.save(address1);
        Address second = addressService.save(new Address.Builder()
                .setStreet("Long Street")
                .setCity("Cape Town")
                .setPostalCode(postalCode)
                .setProvince("Western Cape")
                .setCountry("South Africa")
                .build());

        Address found = addressService.findById(postalCode);
        assertNotNull(found);
        assertEquals(postalCode, found.getPostalCode());

        assertTrue(addressService.deleteById(postalCode));
        assertTrue(addressService.deleteById(postalCode));
        assertFalse(addressService.deleteById(postalCode));
        assertNull(addressService.findById(postalCode));
        assertNotEquals(first.getUnitNumber(), second.getUnitNumber());
    }
}
