import dev.meak.sql.CrudRepository;
import dev.meak.sql.Entity;
import dev.meak.sql.Repository;

@Entity("customers")
class Customer {
    public Long id;
}

@Repository
interface Customers extends CrudRepository<Customer, Long> {}
