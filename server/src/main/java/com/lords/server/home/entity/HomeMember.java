package com.lords.server.home.entity;

import com.lords.server.auth.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@Table(name = "home_members", uniqueConstraints = @UniqueConstraint(name = "uq_home_members_home_user", columnNames = {"home_id", "user_id"}))
public class HomeMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "home_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Home home;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

}
