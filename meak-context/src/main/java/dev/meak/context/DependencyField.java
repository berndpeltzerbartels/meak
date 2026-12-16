package dev.meak.context;

interface DependencyField extends SingletonConsumer {

    boolean isValueAssigned();

    void doInject();
}
