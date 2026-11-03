package agosalert.service;

import agosalert.model.User;
import agosalert.repository.UserRepository;

public class AuthService {
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean register(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return false;
        }
        User newUser = new User(username.trim(), password);
        return userRepository.registerUser(newUser);
    }

    public boolean login(String username, String password) {
        if (username == null || password == null) return false;
        return userRepository.validateUser(username.trim(), password);
    }
}