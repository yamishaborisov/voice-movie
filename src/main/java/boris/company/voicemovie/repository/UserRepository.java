package boris.company.voicemovie.repository;

import boris.company.voicemovie.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO users (username, password) VALUES (:username, :passwordHash)
            ON CONFLICT (username) DO NOTHING
            """, nativeQuery = true)
    int insertIfUsernameAvailable(String username, String passwordHash);

}
