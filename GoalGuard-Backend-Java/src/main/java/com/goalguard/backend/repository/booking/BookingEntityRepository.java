package com.goalguard.backend.repository.booking;

import com.goalguard.backend.entity.booking.AreaEntity;
import com.goalguard.backend.entity.booking.BookingEntity;
import com.goalguard.backend.entity.booking.CourtEntity;
import com.goalguard.backend.entity.booking.FieldTypeEntity;
import com.goalguard.backend.entity.booking.ProductEntity;
import com.goalguard.backend.entity.booking.ProductTypeEntity;
import com.goalguard.backend.entity.booking.ResidenceRuleEntity;
import com.goalguard.backend.entity.booking.ReviewEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class BookingEntityRepository {
    @PersistenceContext
    private EntityManager entities;

    public BigDecimal lockCourtPrice(Object courtId) {
        Integer id = integer(courtId);
        CourtEntity court = id == null ? null : entities.find(CourtEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (court == null || court.price() == null) {
            throw new DataRetrievalFailureException("Court price unavailable");
        }
        return court.price();
    }

    public int createBooking(Object userId, Object courtId, LocalDate date, LocalTime start, LocalTime end,
                      Object paymentMethod, BigDecimal total) {
        BookingEntity booking = new BookingEntity(integer(userId), integer(courtId), date, start, end,
            text(paymentMethod), total);
        entities.persist(booking);
        return booking.id();
    }

    @Transactional
    public int createCatalog(String table, Object name, Object status) {
        String label = text(name);
        String state = text(status);
        return switch (table) {
            case "areas" -> {
                AreaEntity area = new AreaEntity(label, state);
                entities.persist(area);
                yield area.id();
            }
            case "field_types" -> {
                FieldTypeEntity fieldType = new FieldTypeEntity(label, state);
                entities.persist(fieldType);
                yield fieldType.id();
            }
            case "product_types" -> {
                ProductTypeEntity productType = new ProductTypeEntity(label, state);
                entities.persist(productType);
                yield productType.id();
            }
            default -> throw new IllegalArgumentException("Unknown catalog");
        };
    }

    @Transactional
    public int createCourt(Object name, Object areaId, Object fieldTypeId, Object userId, Object status,
                           Object price, Object image, Object description) {
        CourtEntity court = new CourtEntity(text(name), integer(areaId), integer(fieldTypeId), integer(userId),
            text(status), decimal(price), text(image), text(description));
        entities.persist(court);
        return court.id();
    }

    @Transactional
    public int createProduct(Object name, Object price, Object quantity, Object status, Object itemStatus,
                             Object productTypeId, Object userId, Object image) {
        ProductEntity product = new ProductEntity(text(name), decimal(price), integer(quantity), text(status),
            text(itemStatus), integer(productTypeId), integer(userId), text(image));
        entities.persist(product);
        return product.id();
    }

    @Transactional
    public void createResidenceRule(Object title, Object content) {
        entities.persist(new ResidenceRuleEntity(text(title), text(content)));
    }

    @Transactional
    public int createReview(Object rating, Object reviewText, Object customerId, Object courtId) {
        ReviewEntity review = new ReviewEntity(integer(rating), text(reviewText), integer(customerId), integer(courtId));
        entities.persist(review);
        return review.id();
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Integer integer(Object value) {
        BigDecimal number = decimal(value);
        if (number == null) {
            return null;
        }
        try {
            return number.setScale(0, java.math.RoundingMode.HALF_UP).intValueExact();
        } catch (ArithmeticException invalid) {
            throw new DataIntegrityViolationException("Invalid integer", invalid);
        }
    }

    private static BigDecimal decimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean flag) {
            return flag ? BigDecimal.ONE : BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.toString().trim());
        } catch (NumberFormatException invalid) {
            throw new DataIntegrityViolationException("Invalid decimal", invalid);
        }
    }
}
