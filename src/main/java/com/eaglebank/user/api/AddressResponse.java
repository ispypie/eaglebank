package com.eaglebank.user.api;

import com.eaglebank.user.Address;

public record AddressResponse(String line1, String line2, String line3, String town, String county, String postcode) {

    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.line1(),
                address.line2(),
                address.line3(),
                address.town(),
                address.county(),
                address.postcode());
    }
}
