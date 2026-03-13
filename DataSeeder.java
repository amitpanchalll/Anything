package com.hotel.booking.config;

import com.hotel.booking.entity.Role;
import com.hotel.booking.entity.Room;
import com.hotel.booking.entity.RoomStatus;
import com.hotel.booking.entity.RoomType;
import com.hotel.booking.entity.User;
import com.hotel.booking.repository.RoomRepository;
import com.hotel.booking.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, RoomRepository roomRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        seedAdmin();
        seedRooms();
    }

    private void seedAdmin() {
        // Seed an Admin user if none exists
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setName("System Administrator");
            admin.setUsername("admin");
            admin.setEmail("admin@luxestay.com");
            admin.setMobileNumber("+10000000000");
            admin.setPassword(passwordEncoder.encode("admin@123"));
            admin.setAddress("Headquarters");
            admin.setRole(Role.ROLE_ADMIN);
            admin.setActive(true);
            userRepository.save(admin);
            System.out.println("✅ Seeded default Admin user: admin / admin@123");
        }
    }

    private void seedRooms() {
        if (roomRepository.count() == 0) {
            roomRepository.save(new Room("101", RoomType.STANDARD, new BigDecimal("120.00"), "Wi-Fi, TV, AC, Queen Bed", RoomStatus.AVAILABLE, 2, "Cozy standard room for two."));
            roomRepository.save(new Room("102", RoomType.STANDARD, new BigDecimal("120.00"), "Wi-Fi, TV, AC, Queen Bed", RoomStatus.AVAILABLE, 2, "Cozy standard room for two."));
            roomRepository.save(new Room("201", RoomType.DELUXE, new BigDecimal("250.00"), "Wi-Fi, 4K TV, AC, King Bed, Mini Bar", RoomStatus.AVAILABLE, 2, "Spacious deluxe room with premium amenities."));
            roomRepository.save(new Room("202", RoomType.DELUXE, new BigDecimal("250.00"), "Wi-Fi, 4K TV, AC, King Bed, Mini Bar", RoomStatus.AVAILABLE, 2, "Spacious deluxe room with premium amenities."));
            roomRepository.save(new Room("301", RoomType.SUITE, new BigDecimal("500.00"), "Wi-Fi, 4K TV, AC, King Bed, Mini Bar, Balcony, Jacuzzi", RoomStatus.AVAILABLE, 3, "Luxury suite with panoramic views and private jacuzzi."));
            roomRepository.save(new Room("401", RoomType.SUPREME, new BigDecimal("850.00"), "Personal Butler, Private Pool, Wi-Fi, 8K TV, AC", RoomStatus.AVAILABLE, 4, "The ultimate luxury experience. The finest stay possible."));
            System.out.println("✅ Seeded 6 sample rooms.");
        }
    }
}
