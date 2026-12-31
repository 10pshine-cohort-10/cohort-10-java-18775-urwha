package com.tenpearls.contactmanagement.contact.repository;

import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailAddress;
import com.tenpearls.contactmanagement.contact.entity.PhoneNumber;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/** Filters for listing contacts. */
public final class ContactSpecifications {

    private ContactSpecifications() {
    }

    public static Specification<Contact> ownedBy(Long ownerId) {
        return (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
    }

    /**
     * Case-insensitive "contains" on first name, last name, any email or any phone number.
     * Emails and phones are checked with EXISTS subqueries, so a contact never appears twice in a
     * page. locate() is used instead of LIKE so characters such as %, _ and [ need no escaping.
     */
    public static Specification<Contact> matches(String search) {
        String term = search.toLowerCase(Locale.ROOT);
        return (root, query, cb) -> cb.or(
                contains(cb, root.get("firstName"), term),
                contains(cb, root.get("lastName"), term),
                childContains(root, query, cb, EmailAddress.class, "email", term),
                childContains(root, query, cb, PhoneNumber.class, "number", term));
    }

    private static Predicate contains(CriteriaBuilder cb, Expression<String> field, String term) {
        return cb.greaterThan(cb.locate(cb.lower(field), term), 0);
    }

    private static <T> Predicate childContains(Root<Contact> contact, CriteriaQuery<?> query, CriteriaBuilder cb,
                                               Class<T> type, String field, String term) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<T> child = subquery.from(type);
        subquery.select(cb.literal(1))
                .where(cb.equal(child.get("contact"), contact), contains(cb, child.get(field), term));
        return cb.exists(subquery);
    }
}
