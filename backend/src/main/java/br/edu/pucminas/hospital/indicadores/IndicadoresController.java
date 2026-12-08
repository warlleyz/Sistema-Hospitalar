package br.edu.pucminas.hospital.indicadores;

import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/indicadores")
public class IndicadoresController {
    private final IndicadoresService service;

    public IndicadoresController(IndicadoresService service) { this.service = service; }

    @GetMapping
    public IndicadoresService.Indicadores consultar(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return service.consultar(inicio, fim);
    }
}
