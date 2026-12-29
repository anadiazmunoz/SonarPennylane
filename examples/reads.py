import pennylane as qml

device = qml.device("default.qubit", wires=2, shots=None)


@qml.set_shots(512)
@qml.qnode(device)
def circuit():
    qml.Hadamard(wires=0)
    qml.ctrl(qml.PauliX, control=[0])(wires=1)
    left = qml.measure(wires=0)
    right = qml.measure(wires=1)
    return (qml.sample(left), qml.sample(right))
