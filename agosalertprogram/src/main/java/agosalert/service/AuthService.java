package agosalert.service;

import agosalert.model.User;
import agosalert.repository.UserRepository;

// authentication lang nung accs or nung inputs so bawal null then my limits and may set length if gagawa ka ng acc
public class AuthService {
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String register(String username, String password, String role) {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return "Fields cannot be empty.";
        }
        String trimmedUser = username.trim();
        if (trimmedUser.length() < 4 || trimmedUser.length() > 20) {
            return "Username must be between 4 and 20 characters.";
        }
        
        User newUser = new User(trimmedUser, password, role);
        boolean success = userRepository.registerUser(newUser);
        if (success) {
            return "SUCCESS";
        } else {
            return "Registration failed. Username may already exist.";
        }
    }

    public User login(String username, String password, String role) {
        if (username == null || password == null) return null;
        return userRepository.authenticateUser(username.trim(), password, role);
    }

    public boolean deleteAccount(String username) {
        return userRepository.deleteUser(username);
    }
}