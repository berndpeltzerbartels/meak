import @component@;
import java.util.List;

@Component
public class @name@ServiceImpl implements @name@Service {
    private final @name@Repository repository;
    private final @name@Mapper mapper;

    public @name@ServiceImpl(@name@Repository repository, @name@Mapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<@name@> all() {
        return repository.findAll().stream().map(row -> mapper.toModel(row)).toList();
    }

    public @name@Form form(@id@ id) {
        return @existing@ ? mapper.toForm(repository.findById(id).orElseThrow()) : new @name@Form();
    }

    public void save(@id@ id, @name@Form form) {
        var row = @existing@ ? repository.findById(id).orElseThrow() : new @name@@entity@();
@setId@        mapper.update(form, row);
        repository.save(row);
    }

    public void delete(@id@ id) {
        repository.deleteById(id);
    }
}
