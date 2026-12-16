var client = {
    loadFrontlet: function(id) {
         return new Promise((resolve, reject) => {
            resolve(`<m:template>
                        <h5>Frontlet</h5>
                        <div>

                        </div>
                    </m:template>
            `)
         });
    }
}

var config = {
    frontletIds: ['frontletId'],
    frontletAttributes: {
        'frontletId': {}
    }
}


 function getChildElementByName(parent, childName) {
     for (var i = 0; i < parent.childNodes.length; i++) {
         var child = parent.childNodes.item(i);
         if (isElement(child) && child.localName == childName) {
             return child;
         }
     }
 }

 function isElement(node) {
     return node.nodeType == 1;
 }



 function initializeElement(element) {
 }
