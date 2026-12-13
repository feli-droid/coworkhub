package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.presentation.dto.request.MemberCreateRequest;
import com.coworkhub.presentation.dto.request.MemberUpdateRequest;
import com.coworkhub.presentation.dto.response.ConsumptionResponse;
import com.coworkhub.presentation.dto.response.MemberResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/miembros")
public class MemberController {

    private final MemberService memberService;
    private final ConsumptionService consumptionService;

    public MemberController(MemberService memberService, ConsumptionService consumptionService) {
        this.memberService = memberService;
        this.consumptionService = consumptionService;
    }

    @GetMapping
    public List<MemberResponse> findAll(@RequestParam(required = false) String nombre,
                                        @RequestParam(required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @GetMapping("/{id}")
    public MemberResponse findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @PostMapping
    public ResponseEntity<MemberResponse> create(@Valid @RequestBody MemberCreateRequest request) {
        MemberResponse created = memberService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberUpdateRequest request) {
        return memberService.update(id, request);
    }

    @PatchMapping("/{id}/suspender")
    public MemberResponse suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @PatchMapping("/{id}/activar")
    public MemberResponse activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        memberService.delete(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/consumo")
    public ConsumptionResponse consumption(
            @PathVariable Long id,
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "El mes debe tener el formato yyyy-MM")
            String mes) {
        YearMonth month = (mes == null) ? null : YearMonth.parse(mes);
        return consumptionService.getConsumption(id, month);
    }
}