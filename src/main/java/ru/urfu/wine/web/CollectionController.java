package ru.urfu.wine.web;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.urfu.wine.service.CollectionService;
import ru.urfu.wine.web.ApiModels.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CollectionController {
    private final CollectionService service;

    public CollectionController(CollectionService service) {
        this.service = service;
    }

    @GetMapping("/wineries")
    public List<WineryView> wineries() {
        return service.listWineries();
    }

    @PostMapping("/wineries")
    @ResponseStatus(HttpStatus.CREATED)
    public WineryView createWinery(@Valid @RequestBody NewWinery request) {
        return service.createWinery(request);
    }

    @GetMapping("/collectors")
    public List<CollectorView> collectors() {
        return service.listCollectors();
    }

    @PostMapping("/collectors")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectorView createCollector(@Valid @RequestBody NewCollector request) {
        return service.createCollector(request);
    }

    @GetMapping("/bottles")
    public List<BottleView> bottles(@RequestParam(required = false) Long wineryId,
                                   @RequestParam(required = false) Integer vintage,
                                   @RequestParam(required = false) String country) {
        return service.searchBottles(wineryId, vintage, country);
    }

    @PostMapping("/bottles")
    @ResponseStatus(HttpStatus.CREATED)
    public BottleView createBottle(@Valid @RequestBody NewBottle request) {
        return service.createBottle(request);
    }

    @GetMapping("/bottles/{id}")
    public BottleView bottle(@PathVariable long id) {
        return service.getBottle(id);
    }

    @GetMapping("/bottles/{id}/certificate")
    public CertificateView certificate(@PathVariable long id) {
        return service.getCertificate(id);
    }

    @GetMapping("/certificates")
    public CertificateView certificateByNumber(@RequestParam String number) {
        return service.getCertificateByNumber(number);
    }

    @GetMapping("/purchases")
    public List<PurchaseView> purchases(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.purchasesInPeriod(from, to);
    }

    @PostMapping("/purchases")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseView createPurchase(@Valid @RequestBody NewPurchase request) {
        return service.createPurchase(request);
    }

    @GetMapping("/collectors/{id}/purchases/summary")
    public PurchaseSummary summary(@PathVariable long id) {
        return service.summarizePurchases(id);
    }
}
