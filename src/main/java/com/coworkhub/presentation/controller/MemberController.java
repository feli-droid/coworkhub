package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.presentation.dto.request.MemberCreateRequest;
import com.coworkhub.presentation.dto.request.MemberUpdateRequest;
import com.coworkhub.presentation.dto.response.MemberResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** Gestión de miembros (RF-02). */
@RestController
@RequestMapping("/api/miembros")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    /** GET /api/miembros?nombre=&estado=  (filtros opcionales) */
    @GetMapping
    public List<MemberResponse> findAll(@RequestParam(required = false) String nombre,
                                        @RequestParam(required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @GetMapping("/{id}")
    public MemberResponse findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    /** POST /api/miembros -> crea miembro + cuenta (201) */
    @PostMapping
    public ResponseEntity<MemberResponse> create(@Valid @RequestBody MemberCreateRequest request) {
        MemberResponse created = memberService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** PUT /api/miembros/{id} -> actualiza nombre, email y plan */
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
}