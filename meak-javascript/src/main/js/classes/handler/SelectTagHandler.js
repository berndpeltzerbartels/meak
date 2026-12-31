class SelectTagHandler extends InputTagHandler {
    constructor(element) {
        super(element);
    }


    /**
     * @override
     */
    refreshFormData(data) {
        if (this.binding) {
            var path = doSplit(this.binding, '.');
            var value = data.getValue(path);
            this.updateOptions(value);
        }
    }

    /**
     * Returns the current value of the select element. In case the select allows selecting multiple options, 
     * this will return an array of selected values.
     * 
     * @public
     * @override
     * @returns {any}
     */
    getValue() {
        const isMultiple = this.tag.multiple;
        if (isMultiple) {
            return Array.from(this.tag.selectedOptions).map(option => option.value);
        }
        return this.tag.value;
    }

    /**
     * @private
     * @param {any} value 
     */
    updateOptions(value) {
        const isArray = Array.isArray(value);
        for (const option of this.optionElements()) {
            if (isArray) {
                option.selected = value.some(item => this.isEqual(option.value, item));
            } else if (value === null) {
                option.selected = (option.value === '' || option.value === null);
            } else {
                option.selected = this.isEqual(option.value, value);
            }
        }
    }

    /**
     * @private
     * @returns {NodeList}
     */
    optionElements() {
        var selectTag = this.tag;
        var options = [];
        for (var i = 0; i < selectTag.options.length; i++) {
            options.push(selectTag.options.item(i));
        }
        return options;
    }

    // MEAK serializes enum fields as objects, but option values are strings.
    isEqual(optionValue, value) {
        if (!isSet(value)) {
            return !isSet(optionValue);
        }
        const key = typeof value === 'object' && typeof value.name === 'string' ? value.name : value;
        return String(optionValue) === String(key);
    }
}
