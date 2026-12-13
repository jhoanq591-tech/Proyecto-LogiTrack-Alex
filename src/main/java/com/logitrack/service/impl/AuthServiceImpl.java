package com.logitrack.service.impl;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.dto.request.LoginRequestDto;
import com.logitrack.dto.request.RefreshTokenRequestDto;
import com.logitrack.dto.request.RegisterRequestDto;
import com.logitrack.dto.response.AuthResponseDto;
import com.logitrack.exception.ConflictException;
import com.logitrack.exception.CredencialesInvalidasException;
import com.logitrack.exception.TokenInvalidoException;
import com.logitrack.model.Usuario;
import com.logitrack.repository.UsuarioRepository;
import com.logitrack.security.JwtService;
import com.logitrack.service.AuthService;
import com.logitrack.service.RefreshTokenService;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String TIPO_TOKEN = "Bearer";

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, UserDetailsService userDetailsService,
                           UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                           JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional
    public AuthResponseDto login(LoginRequestDto dto) {
        String email = normalizar(dto.email());
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, dto.password()));
        } catch (AuthenticationException e) {
            throw new CredencialesInvalidasException();
        }
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow(CredencialesInvalidasException::new);
        return construirRespuesta(usuario);
    }

    @Override
    @Transactional
    public AuthResponseDto register(RegisterRequestDto dto) {
        String email = normalizar(dto.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflictException("Ya existe un usuario con el correo " + email);
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(dto.nombre().trim());
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(dto.password()));
        usuario.setRol(dto.rol());
        return construirRespuesta(usuarioRepository.save(usuario));
    }

    /** Sin rollback ante TokenInvalidoException para que persista la revocación por reutilización. */
    @Override
    @Transactional(noRollbackFor = TokenInvalidoException.class)
    public AuthResponseDto refresh(RefreshTokenRequestDto dto) {
        Usuario usuario = refreshTokenService.consumir(dto.refreshToken());
        return construirRespuesta(usuario);
    }

    private AuthResponseDto construirRespuesta(Usuario usuario) {
        UserDetails detalles = userDetailsService.loadUserByUsername(usuario.getEmail());
        return new AuthResponseDto(jwtService.generarToken(detalles), refreshTokenService.emitir(usuario),
                TIPO_TOKEN, usuario.getNombre(), usuario.getEmail(), usuario.getRol(),
                jwtService.getExpirationMs());
    }

    private String normalizar(String email) {
        return email.trim().toLowerCase();
    }
}
