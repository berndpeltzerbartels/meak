import dev.meak.Action
import dev.meak.FormData
import dev.meak.Frontlet
import dev.meak.FrontletParameter
import dev.meak.FrontletResponse

@Frontlet
class @name@FormFrontlet(private val service: @name@Service) {
    @FormData("@key@")
    fun form(@FrontletParameter("id") id: @id@): @name@Form = service.form(id)

    @Action("save")
    fun save(@FrontletParameter("id") id: @id@, @FormData("@key@") form: @name@Form): FrontletResponse {
        service.save(id, form)
        return FrontletResponse(@name@ListFrontlet::class.java)
    }

    @Action("cancel")
    fun cancel() = FrontletResponse(@name@ListFrontlet::class.java)
}
