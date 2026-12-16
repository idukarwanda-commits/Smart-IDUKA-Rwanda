package IDUKA.rw.Smart.IDUKA.Repository;

import IDUKA.rw.Smart.IDUKA.Model.Customer;
import IDUKA.rw.Smart.IDUKA.dto.CustomerSummary;
import IDUKA.rw.Smart.IDUKA.dto.TopCustomerSummary;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByShopIdAndNormalizedPhone(Long shopId, String normalizedPhone);

    Optional<Customer> findFirstByShopIdAndNormalizedNameOrderByIdAsc(Long shopId, String normalizedName);

    Optional<Customer> findFirstByShopIdAndNormalizedNameAndNormalizedPhoneIsNullOrderByIdAsc(
            Long shopId, String normalizedName);

    @Query("""
            select new IDUKA.rw.Smart.IDUKA.dto.CustomerSummary(
                c.id,
                c.name,
                c.phone,
                coalesce((select sum(s.totalAmount) from Sale s where s.customer.id = c.id), 0),
                coalesce((select sum(s.totalAmount - s.amountPaid) from Sale s where s.customer.id = c.id), 0)
                    + coalesce((select sum(l.amount - l.amountPaid) from CustomerLoan l where l.customer.id = c.id), 0),
                c.creditLimit,
                (select count(s) from Sale s where s.customer.id = c.id)
                    + (select count(l) from CustomerLoan l where l.customer.id = c.id)
            )
            from Customer c
            where c.shop.id = :shopId
            order by c.name
            """)
    Page<CustomerSummary> findSummariesByShopId(@Param("shopId") Long shopId, Pageable pageable);

    @Query("""
            select new IDUKA.rw.Smart.IDUKA.dto.CustomerSummary(
                c.id,
                c.name,
                c.phone,
                coalesce((select sum(s.totalAmount) from Sale s where s.customer.id = c.id), 0),
                coalesce((select sum(s.totalAmount - s.amountPaid) from Sale s where s.customer.id = c.id), 0)
                    + coalesce((select sum(l.amount - l.amountPaid) from CustomerLoan l where l.customer.id = c.id), 0),
                c.creditLimit,
                (select count(s) from Sale s where s.customer.id = c.id)
                    + (select count(l) from CustomerLoan l where l.customer.id = c.id)
            )
            from Customer c
            where c.shop.id = :shopId
            order by c.name
            """)
    java.util.List<CustomerSummary> findAllSummariesByShopId(@Param("shopId") Long shopId);

    Optional<Customer> findByIdAndShopId(Long id, Long shopId);

    @Query(
            value = """
                    select new IDUKA.rw.Smart.IDUKA.dto.TopCustomerSummary(c.name, sum(s.totalAmount))
                    from Sale s join s.customer c
                    where c.shop.id = :shopId
                    group by c.id, c.name
                    order by sum(s.totalAmount) desc
                    """,
            countQuery = """
                    select count(distinct c.id)
                    from Sale s join s.customer c
                    where c.shop.id = :shopId
                    """)
    Page<TopCustomerSummary> findTopCustomersByShopId(@Param("shopId") Long shopId, Pageable pageable);
}
