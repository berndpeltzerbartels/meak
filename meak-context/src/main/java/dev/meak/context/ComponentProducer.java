package dev.meak.context;

interface ComponentProducer {


    void addComponentCreationListener(ComponentCreationListener listener);

    Class<?> getResultClass();

}
