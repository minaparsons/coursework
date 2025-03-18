-- doing the report here so we can both see and edit --

Features of MyGameState - can be static, as use of this class does not depend on an instance of GameState, i.e we don't create a GameState object then want GameState.MyGameState.
All attributes, except moves, are final - this is because values do not change during the object's lifetime - e.g when "remaining" changes, we return a new MyGameState object through the advance method. Note that moves is not final, this is because moves changes within the object - if there's a winner calculated then moves is set to an empty set.

Advance() - the advance method employs the use of the visitor pattern to process whether the player is using a single or double move. I have opted to use an anonymous inner class, as the Visitor is only used within advance, so I didn't feel the need to define it outside of the scope of the method. 
