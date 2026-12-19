import @component@;
import java.util.List;

@Component
public class @name@ServiceImpl implements @name@Service {
    private final @name@Repository repository;

    public @name@ServiceImpl(@name@Repository repository) {
        this.repository = repository;
    }

    public List<@name@> all() {
        return repository.findAll().stream()
                .map(row -> @mapRow@)
                .toList();
    }

    public @name@Form form(@id@ id) {
        var form = new @name@Form();
        if (@existing@) {
            var row = repository.findById(id).orElseThrow();
@load@
        }
        return form;
    }

    public void save(@id@ id, @name@Form form) {
        var row = @existing@ ? repository.findById(id).orElseThrow() : new @name@@entity@();
@save@
        repository.save(row);
    }

    public void delete(@id@ id) {
        repository.deleteById(id);
    }
}
