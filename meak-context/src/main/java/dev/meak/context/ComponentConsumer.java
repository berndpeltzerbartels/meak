package dev.meak.context;

import java.util.Collection;

interface ComponentConsumer {

    void mapProducers(Collection<ComponentProducer> producers);

    void mapInitialComponents(Collection<Object> components);

}
