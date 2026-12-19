import @component@

@Component
class @name@ServiceImpl(private val repository: @name@Repository) : @name@Service {
    override fun all(): List<@name@> = repository.findAll().map { row ->
        @name@(row.id, @arguments@)
    }

    override fun form(id: @id@): @name@Form {
        val form = @name@Form()
        if (@existing@) {
            val row = repository.findById(id).orElseThrow()
@load@
        }
        return form
    }

    override fun save(id: @id@, form: @name@Form) {
        val row = if (@existing@) repository.findById(id).orElseThrow() else @name@@entity@()
@save@
        repository.save(row)
    }

    override fun delete(id: @id@) {
        repository.deleteById(id)
    }
}
