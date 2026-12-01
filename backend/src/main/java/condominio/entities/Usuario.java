package condominio.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_persona", unique = true)
    private Residente persona;

    @Column(nullable = false, length = 160, columnDefinition = "varchar(160) default 'Administrador'")
    private String nombre;

    @Column(nullable = false, unique = true, length = 190)
    private String correo;

    @Column(name = "clave_hash", nullable = false, length = 180)
    private String password;

    @Column(nullable = false, length = 20)
    private String rol;

    @Column(nullable = false)
    private byte estado;

    protected Usuario() {}

    public Usuario(Residente persona, String nombre, String correo, String password, String rol, byte estado) {
        this.persona = persona;
        this.nombre = nombre;
        this.correo = correo;
        this.password = password;
        this.rol = rol;
        this.estado = estado;
    }

    public Long getId() { return id; }
}
