package edu.campus.library.security;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.credential.Credential;
import jakarta.security.enterprise.credential.UsernamePasswordCredential;
import jakarta.security.enterprise.identitystore.CredentialValidationResult;
import jakarta.security.enterprise.identitystore.IdentityStore;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * In-memory identity store: users librarian (STAFF) and student (MEMBER).
 * The passwords are not in the code or in Git: they are read once, at startup, from a local
 * properties file (see users.example.properties) whose path is in LIBRARY_USERS_FILE
 * (environment variable) or library.users.file (system property).
 */
@ApplicationScoped
public class InMemoryUserStore implements IdentityStore {

    private static final Logger LOG = Logger.getLogger(InMemoryUserStore.class.getName());

    private record User(String password, Set<String> groups) {
    }

    private final Map<String, User> users = new HashMap<>();

    @PostConstruct
    void load() {
        String file = System.getProperty("library.users.file", System.getenv("LIBRARY_USERS_FILE"));
        if (file == null || !Files.isRegularFile(Path.of(file))) {
            LOG.warning("No users file (LIBRARY_USERS_FILE=" + file + "): every protected call will get 401");
            return;
        }
        Properties props = new Properties();
        try (Reader in = Files.newBufferedReader(Path.of(file), StandardCharsets.UTF_8)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read users file " + file, e);
        }
        for (String name : new String[]{"librarian", "student"}) {
            String password = props.getProperty(name + ".password");
            String groups = props.getProperty(name + ".groups", "");
            if (password != null && !password.isBlank()) {
                users.put(name, new User(password, Arrays.stream(groups.split(","))
                        .map(String::trim).filter(g -> !g.isEmpty()).collect(Collectors.toUnmodifiableSet())));
            }
        }
        LOG.info("Loaded users " + users.keySet() + " from " + file);
    }

    @Override
    public CredentialValidationResult validate(Credential credential) {
        if (!(credential instanceof UsernamePasswordCredential login)) {
            return CredentialValidationResult.NOT_VALIDATED_RESULT;
        }
        User user = users.get(login.getCaller());
        if (user == null || !sameText(user.password(), login.getPasswordAsString())) {
            return CredentialValidationResult.INVALID_RESULT;
        }
        return new CredentialValidationResult(login.getCaller(), user.groups());
    }

    private static boolean sameText(String expected, String given) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
