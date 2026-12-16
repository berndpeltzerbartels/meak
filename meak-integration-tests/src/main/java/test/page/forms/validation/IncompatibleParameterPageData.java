package test.page.forms.validation;

import lombok.Data;
import dev.meak.validation.Mandatory;

@Data
class IncompatibleParameterPageData {

    @Mandatory
    private Integer integerFieldMandatory;

    private Integer integerField;
}
