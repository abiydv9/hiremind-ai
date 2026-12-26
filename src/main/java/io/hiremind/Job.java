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
@Table(name="jobs")
public class Job {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Column(nullable=false, length=120)
    public String title;
    @Column(nullable=false, length=8000)
    public String description;
}

interface JobRepository extends JpaRepository<Job,Long> {}

@RestController
@RequestMapping("/api/jobs")
@SecurityRequirement(name="jwt")
class JobController {
    record JobInput(@NotBlank @Size(max=120) String title, @NotBlank @Size(max=8000) String description) {}
    private final JobRepository repository;

    JobController(JobRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    List<Job> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    Job get(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Job create(@Valid @RequestBody JobInput input) {
        return save(new Job(), input);
    }

    @PutMapping("/{id}")
    Job update(@PathVariable Long id, @Valid @RequestBody JobInput input) {
        return save(get(id), input);
    }

    private Job save(Job row, JobInput input) {
        row.title = input.title().strip();
        row.description = input.description().strip();
        return repository.save(row);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        repository.delete(get(id));
    }
}
