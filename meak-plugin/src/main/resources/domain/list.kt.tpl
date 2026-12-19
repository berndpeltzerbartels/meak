import dev.meak.Action
import dev.meak.ActionParameter
import dev.meak.Frontlet
import dev.meak.ModelData

@Frontlet
class @name@ListFrontlet(private val service: @name@Service) {
    @ModelData("items")
    fun items(): List<@name@> = service.all()

    @Action("delete")
    fun delete(@ActionParameter("id") id: @id@) = service.delete(id)
}
