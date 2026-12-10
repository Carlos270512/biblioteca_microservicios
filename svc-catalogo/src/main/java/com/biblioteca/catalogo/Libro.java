package com.biblioteca.catalogo;
public record Libro(String isbn, String titulo, String autor, String genero,
    Integer anioPublicacion, Boolean disponible, Integer copiasTotales, Integer copiasDisponibles) {}
