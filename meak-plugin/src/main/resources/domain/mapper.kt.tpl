import @component@

@Component
class @name@Mapper {
    fun toModel(row: @name@@entity@): @name@ = @name@(row.id, @arguments@)

    fun toForm(row: @name@@entity@): @name@Form {
        val form = @name@Form()
@load@
        return form
    }

    fun update(form: @name@Form, row: @name@@entity@) {
@save@
    }@listMapping@
}
