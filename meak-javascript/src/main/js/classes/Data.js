/**
 * Hierarchical page-data
 */
class Data {

    /**
     *
     * @param {any} values
     * @param {Data} parentData
     */
    constructor(values, parentData = undefined) {
        this.values = values;
        this.parentData = parentData;
        this.validationPath = '';
        this.load = 'INITIAL';
    }
    /**
     * @public
     * @param {Array<string>} path the path of the data value
     * @returns {any}
     */
    getValue(path) {
        if (path == undefined || path.length == 0) {
            throw new Error('Path is undefined or empty (1)');
        } 
        // Resolve a framework namespace as a whole. A missing child must not fall
        // through to a same-named property of the application's model.
        if (this.context && Object.prototype.hasOwnProperty.call(this.context.values, path[0])) {
            return this.context.getValue(path);
        }
        var dataNode = this.values;
        for (var i = 0; i < path.length; i++) {
            var key = path[i];
            if (dataNode[key] != undefined) {
                dataNode = dataNode[key];
                
                // Special handling for Store objects (localStorage, sessionStorage, etc.)
                if (dataNode && typeof dataNode.getValue === 'function' && i < path.length - 1) {
                    // Remaining path should be resolved by the Store
                    const remainingPath = path.slice(i + 1).join('.');
                    return dataNode.getValue(remainingPath);
                }
            } else {
                dataNode = undefined;
                break;
            }
        }
        if (dataNode === undefined && this.parentData) {
            return this.parentData.getValue(path)
        }
        return dataNode;
    }

    getValueByPath(pathStr) {
        return this.getValue(this.doSplit(pathStr));
    }

    /**
     * @public
     * @returns {Array<string>}
     */
    getKeys() {
        return Object.keys(this.values);
    }

    setContextValue(path, value) {
        if (!this.context) {
            this.context = new Data({_meak: {model: this.values}});
        }
        this.context.setValue(path, value);
    }

    setValueByPath(pathStr, value) {
        if (pathStr == undefined || pathStr.length == 0) {
            throw new Error('Path is undefined or empty (2)');
        } 
        this.setValue(this.doSplit(pathStr, '.'), value);
    }
    /**
     * @public
     * @param {array<string>} path
     * @param {any} value
     */
    setValue(path, value) {
        if (path == undefined || path.length == 0) {
            throw new Error('Path is undefined or empty (3)');
        } 
        var parentDataNode = this.values;
        for (var i = 0; i < path.length - 1; i++) {
            var key = path[i];
            var dataNode = parentDataNode[key];
            if (!dataNode) {
                dataNode = {};
                parentDataNode[key] = dataNode;
            }
            parentDataNode = dataNode;
        }
        var key = path[path.length - 1];
        parentDataNode[key] = value;
    }

    /**
     @ @public
     * @param {String[]} keys 
     * @return {any}
     */
    getValues(keys) {
        var result = {};
        for (var key of keys) {
            result[key] = this.values[key];
        }
        return result;
    }

    /**
 * Splits a path like "a[2].b.c[3]" into parts: ["a", "2", "b", "c", "3"]
 * Ultra-fast: No regex
 * @param {string} path 
 * @param {string} separator 
 * @returns {Array<string>}
 */
 doSplit(path, separator = '.') {
    if (path == undefined || path.length == 0) {
        throw new Error('Path is undefined or empty (4)');
    }
    var parts = [];
    var current = '';
    for (var i = 0; i < path.length; i++) {
        var ch = path[i];
        if (ch === separator) {
            if (current.length > 0) {
                parts.push(current);
                current = '';
            }
        } else if (ch === '[') {
            if (current.length > 0) {
                parts.push(current);
                current = '';
            }
            i++;
            var idx = '';
            while (i < path.length && path[i] !== ']') {
                idx += path[i];
                i++;
            }
            if (idx.length > 0) {
                parts.push(idx);
            }
        } else {
            current += ch;
        }
    }
    if (current.length > 0) {
        parts.push(current);
    }
    return parts;
}
}
