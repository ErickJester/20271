package com.ipn.mx.entidades;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name="Frase")
public class Frase implements Serializable {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column(name="idFrase",nullable = false)
    private Long idFrase;
    @Column(length = 500,nullable = false)
    private String textoFrase;
    @Column(length = 150,nullable = false)
    private String autorFrase;
}

