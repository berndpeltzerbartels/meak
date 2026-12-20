import @component@

@Component
class @name@ServiceImpl(
    private val repository: @name@Repository,
    private val mapper: @name@Mapper
) : @name@Service {
    override fun all(): List<@name@> = repository.findAll().map(mapper::toModel)

    override fun form(id: @id@): @name@Form =
        if (@existing@) mapper.toForm(repository.findById(id).orElseThrow()) else @name@Form()

    override fun save(id: @id@, form: @name@Form) {
        val row = if (@existing@) repository.findById(id).orElseThrow() else @name@@entity@()
@setId@        mapper.update(form, row)
        repository.save(row)
    }

    override fun delete(id: @id@) {
        repository.deleteById(id)
    }
}
