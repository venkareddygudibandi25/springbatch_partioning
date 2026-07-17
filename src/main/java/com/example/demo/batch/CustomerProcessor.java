package com.example.demo.batch;

import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import com.example.demo.entity.Customer;

@Component
public class CustomerProcessor implements ItemProcessor<Customer, Customer> {

    private String trim(String v) { return v == null ? null : v.trim(); }

    @Override
    public Customer process(Customer c) {
        // ✅ Normalize first (so validations/DB see clean values)
        c.setFirstName(trim(c.getFirstName()));
        c.setLastName(trim(c.getLastName()));
        c.setEmail( (trim(c.getEmail()) == null) ? null : trim(c.getEmail()).toLowerCase());
        c.setGender(trim(c.getGender()));
        c.setContactNo(trim(c.getContactNo()));
        c.setCountry(trim(c.getCountry()));

        // ✅ Required field checks
        if (c.getFirstName() == null || c.getFirstName().isEmpty())
            throw new RuntimeException("First Name is missing.");
        if (c.getLastName() == null || c.getLastName().isEmpty())
            throw new RuntimeException("Last Name is missing.");
        if (c.getEmail() == null || c.getEmail().isEmpty())
            throw new RuntimeException("Email is missing.");
        if (!c.getEmail().contains("@") || !c.getEmail().contains("."))
            throw new RuntimeException("Invalid Email format.");
        if (c.getContactNo() == null || !c.getContactNo().matches("\\d{8,}"))
            throw new RuntimeException("Invalid Contact Number.");
        if (c.getDob() == null)
            throw new RuntimeException("Invalid DOB format. Expected yyyy-MM-dd.");

        // 🚫 No existsByEmail() here — we rely on DB unique index (faster, race-safe)
        return c;
    }
}
