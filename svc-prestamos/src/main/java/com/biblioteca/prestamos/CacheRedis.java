package com.biblioteca.prestamos;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Service
public class CacheRedis {
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final Duration ttl;
    // Namespace por ejecución: evita recuperar datos viejos si se reinicia la BD en memoria.
    private final String prefijo = "biblioteca:prestamos:" + UUID.randomUUID() + ":";

    public CacheRedis(StringRedisTemplate redis, ObjectMapper json,
                      @Value("${biblioteca.cache.ttl}") long segundos) {
        this.redis = redis; this.json = json; this.ttl = Duration.ofSeconds(segundos);
    }

    public <T> Map<String, Object> consultar(String id, Class<T> tipo, Supplier<T> buscar) {
        long inicio = System.nanoTime();
        String key = prefijo + id;
        String valor = redis.opsForValue().get(key);
        T dato;
        String fuente;
        if (valor != null) {
            dato = json.readValue(valor, tipo);
            fuente = "CACHE Redis";
        } else {
            // Simula el tiempo de consulta de una base de datos para la práctica.
            try { Thread.sleep(80); } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Consulta interrumpida");
            }
            dato = buscar.get();
            if (dato == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
            redis.opsForValue().set(key, json.writeValueAsString(dato), ttl);
            fuente = "BASE DE DATOS";
        }
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("fuente", fuente);
        respuesta.put("tiempoMs", Math.round((System.nanoTime()-inicio)/10000.0)/100.0);
        respuesta.put("ttlSegundos", ttl.toSeconds());
        respuesta.put("data", dato);
        return respuesta;
    }

    public void invalidar(String id) { redis.delete(prefijo + id); }
}
