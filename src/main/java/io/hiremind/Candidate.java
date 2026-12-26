package io.hiremind;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;

@Entity
@Table(name="candidates")
public class Candidate {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Column(nullable=false, length=120)
    public String name;
    @Column(nullable=false, length=8000)
    public String email;
}

interface CandidateRepository extends JpaRepository<Candidate,Long> {}

@RestController
@RequestMapping("/api/candidates")
@SecurityRequirement(name="jwt")
class CandidateController {
    record CandidateInput(@NotBlank @Size(max=120) String name, @Email @NotBlank @Size(max=254) String email) {}
    private final CandidateRepository repository;

    CandidateController(CandidateRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    List<Candidate> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    Candidate get(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Candidate create(@Valid @RequestBody CandidateInput input) {
        return save(new Candidate(), input);
    }

    @PutMapping("/{id}")
    Candidate update(@PathVariable Long id, @Valid @RequestBody CandidateInput input) {
        return save(get(id), input);
    }

    private Candidate save(Candidate row, CandidateInput input) {
        row.name = input.name().strip();
        row.email = input.email().strip();
        return repository.save(row);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        repository.delete(get(id));
    }
}
