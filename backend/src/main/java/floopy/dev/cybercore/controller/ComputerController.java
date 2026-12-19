package floopy.dev.cybercore.controller;

import floopy.dev.cybercore.dao.ComputerRequest;
import floopy.dev.cybercore.service.FloorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class ComputerController {
    public record RateChange(@Min(1) @Max(100_000) int rate) {}

    private final FloorService floor;

    public ComputerController(FloorService floor) {
        this.floor = floor;
    }

    @PostMapping("/computers")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@Valid @RequestBody ComputerRequest input) {
        floor.save(input.id(), input.code(), input.zoneId(), input.hardware(), input.maintenance());
    }

    @PostMapping("/zones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@PathVariable long id, @Valid @RequestBody RateChange input) {
        floor.setRate(id, input.rate());
    }
}
