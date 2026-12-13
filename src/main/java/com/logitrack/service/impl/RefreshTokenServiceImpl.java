package com.logitrack.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.exception.TokenInvalidoException;
import com.logitrack.model.RefreshToken;
import com.logitrack.model.Usuario;
import com.logitrack.repository.RefreshTokenRepository;
import com.logitrack.service.RefreshTokenService;

@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final int BYTES_DEL_TOKEN = 32;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long vigenciaMs;

    public RefreshTokenServiceImpl(RefreshTokenRepository refreshTokenRepository,
                                   @Value("${app.jwt.refresh-expiration-ms}") long vigenciaMs) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.vigenciaMs = vigenciaMs;
    }

    @Override
    @Transactional
    public String emitir(Usuario usuario) {
        byte[] bytes = new byte[BYTES_DEL_TOKEN];
        ALEATORIO.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setTokenHash(hash(valor));
        token.setUsuario(usuario);
        token.setExpiraEn(LocalDateTime.now().plus(Duration.ofMillis(vigenciaMs)));
        refreshTokenRepository.save(token);
        return valor;
    }

    /** Sin rollback ante TokenInvalidoException: la revocación masiva por reutilización debe persistir. */
    @Override
    @Transactional(noRollbackFor = TokenInvalidoException.class)
    public Usuario consumir(String refreshToken) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(TokenInvalidoException::new);

        if (token.isRevocado()) {
            refreshTokenRepository.revocarTodosDe(token.getUsuario().getId());
            throw new TokenInvalidoException();
        }
        if (token.getExpiraEn().isBefore(LocalDateTime.now())) {
            throw new TokenInvalidoException();
        }
        token.setRevocado(true);
        return token.getUsuario();
    }

    private String hash(String valor) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}
