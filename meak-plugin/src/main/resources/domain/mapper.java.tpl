import @component@;

@Component
public class @name@Mapper {
    public @name@ toModel(@name@@entity@ row) {
@mapRow@
    }

    public @name@Form toForm(@name@@entity@ row) {
        var form = new @name@Form();
@load@
        return form;
    }

    public void update(@name@Form form, @name@@entity@ row) {
@save@
    }@listMapping@
}
