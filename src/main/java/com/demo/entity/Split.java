package com.demo.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "splits")
@Getter @Setter @NoArgsConstructor
@AllArgsConstructor
public class Split {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String groupName;

    @Column(nullable = false)
    private String paymentType; // e.g., Food, Grocery, Trip

    //this reduces as each person pays
    @Column(nullable = false)
    private Double totalAmount;

    private Double splitAmount;

    @Column(nullable = false)
    private Integer splitNumber; // Number of people splitting the bill

    private String creatorUpiId; // UPI ID of the person who paid

    @ManyToOne
    @JoinColumn(name = "creator_id")
    private User creator; // The person who paid and needs to be reimbursed

    @ManyToMany
    @JoinTable(
        name = "split_users",
        joinColumns = @JoinColumn(name = "split_id"),
        inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private List<User> users;

    @ElementCollection
    @CollectionTable(name = "split_payments", joinColumns = @JoinColumn(name = "split_id"))
    @Column(name = "payment_info")
    private List<String> paymentsDone= new ArrayList<>();
}
