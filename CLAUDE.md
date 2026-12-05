# Repository Instructions


### Documentation

- Use only 80 chars per line for documentation text.
- Don't use —, ---, and emojis in generated text.
- Use Mermaid to generate class diagrams.
    - Use direction LR
    - Add a : between an attribute name and type, e.g. id:int
    - Make the constructor static (add $ at the end)
- Use Mermaid to generate object diagrams.
    - Use a classDiagram with one class per object
    - Underline the object name and type with <u>, e.g.
        class root["<u>root : Directory</u>"]
    - Show attribute values in the class body, e.g. name = "/"
- Use Mermaid to generate sequence diagrams.
    - Don't repeat the participants at the bottom, start the diagram with
        %%{init: {"sequence": {"mirrorActors": false}}}%%
    - Underline the object name and type of each participant with the
        Unicode combining low line (U+0332) after every character, because
        Mermaid does not render HTML tags in participant names, e.g.
        participant client as :̲P̲r̲o̲x̲y̲T̲e̲s̲t̲