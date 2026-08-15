package com.acme.ordermanagementsystem.repository

import com.acme.ordermanagementsystem.domain.Order
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface OrderRepository : JpaRepository<Order, UUID>
