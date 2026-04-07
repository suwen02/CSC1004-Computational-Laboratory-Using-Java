import tkinter as tk
import random
import time

# Game Constants
gw = 800  # Game window width
gh = 800  # Game window height
sz = 20   # Size of each snake segment and food item
spd = 150 # Milliseconds between snake moves - lower is faster
msl = 8   # Maximum length the snake can reach

# Colors
bgc = "#2E2E2E"  # Background Color - Dark Gray
sc = "#66CCFF"   # Snake Color - Blue
fc1 = "#39C5BB"  # Food Color Type 1 - Green (for +1 length)
fc2 = "#FFA500"  # Food Color Type 2 - Yellow (for +2 length)
tc = "#ECF0F1"   # Text Color - Light Gray

class SnakeGame:
    def __init__(self, master_window):
        """
        Initializes the Snake game.
        Sets up the game window, canvas, binds keys, and starts the game.
        """
        self.m = master_window
        self.m.title("Python Snake Game") # Window Title
        self.m.resizable(False, False) # Prevent window resizing

        # Calculate game dimensions in terms of segments
        self.gwd = gw // sz # Grid width
        self.ght = gh // sz # Grid height

        self.cv = tk.Canvas(self.m, bg=bgc,
                                width=gw, height=gh)
        self.cv.pack()

        # Center the window on the screen
        self.center_window()

        # Game state variables
        self.sgmts = []  # Snake segments list
        self.fds = []    # Food items list
        self.d = "Right" # Initial direction
        self.nd = "Right"# New direction, to handle rapid key presses
        self.scr = 0     # Score, which is the length of the snake
        self.gof = False # Game over flag
        self.st = None   # Game start time
        self.pg = 0      # Pending growth segments for the snake
        self.gor = ""    # Game over reason


        # Bind arrow keys to change direction
        self.m.bind("<Left>", lambda e: self.change_direction("Left"))
        self.m.bind("<Right>", lambda e: self.change_direction("Right"))
        self.m.bind("<Up>", lambda e: self.change_direction("Up"))
        self.m.bind("<Down>", lambda e: self.change_direction("Down"))

        self.start_game()

    def center_window(self):
        self.m.update_idletasks() # Ensure window dimensions are up-to-date
        w = self.m.winfo_width()
        h = self.m.winfo_height()
        x_pos = (self.m.winfo_screenwidth() // 2) - (w // 2)
        y_pos = (self.m.winfo_screenheight() // 2) - (h // 2)
        self.m.geometry(f'{w}x{h}+{x_pos}+{y_pos}')


    def start_game(self):
        self.gof = False
        self.d = "Right"
        self.nd = "Right"
        self.pg = 0
        self.st = time.time()
        self.gor = ""

        # Initial snake position (3 segments)
        self.sgmts = [
            (self.gwd // 2, self.ght // 2),
            (self.gwd // 2 - 1, self.ght // 2),
            (self.gwd // 2 - 2, self.ght // 2)
        ]
        self.scr = len(self.sgmts)

        self.fds = [] # Clear existing food
        self.create_food() # Create the first food item

        self.cv.delete(tk.ALL) # Clear canvas from previous game
        self.draw_elements()
        self.game_loop()

    def game_loop(self):
        if self.gof:
            self.display_game_over()
            return

        self.d = self.nd # Apply the new direction
        self.move_snake()

        if self.check_collisions() or self.scr >= msl:
            self.gof = True
            if self.scr >= msl and not self.gor: # Only if gor is not already set by other collisions
                self.gor = f"Congratulations! You reached the max length of {msl}!"
            self.display_game_over()
            return

        self.check_food_eaten()
        self.draw_elements()

        self.m.after(spd, self.game_loop)

    def move_snake(self):
        hx, hy = self.sgmts[0] # Head coordinates

        if self.d == "Left":
            nh = (hx - 1, hy) # New head
        elif self.d == "Right":
            nh = (hx + 1, hy)
        elif self.d == "Up":
            nh = (hx, hy - 1)
        elif self.d == "Down":
            nh = (hx, hy + 1)
        else: # Should not happen
            return

        self.sgmts.insert(0, nh)

        if self.pg > 0:
            self.pg -= 1
            self.scr +=1 # Update score as snake grows
        else:
            self.sgmts.pop()


    def change_direction(self, ndir):
        # Prevent immediate reversal
        if ndir == "Left" and self.d != "Right":
            self.nd = ndir
        elif ndir == "Right" and self.d != "Left":
            self.nd = ndir
        elif ndir == "Up" and self.d != "Down":
            self.nd = ndir
        elif ndir == "Down" and self.d != "Up":
            self.nd = ndir

    def create_food(self):
        while True:
            fx = random.randint(0, self.gwd - 1)
            fy = random.randint(0, self.ght - 1)
            fp = (fx, fy) # Food position

            # Check if food position overlaps with snake body or existing food
            is_overlapping_snake = fp in self.sgmts
            is_overlapping_other_food = fp in [f['pos'] for f in self.fds]

            if not is_overlapping_snake and not is_overlapping_other_food:
                # Determine food type (70% chance for type 1, 30% for type 2)
                if random.random() < 0.7:
                    ft = 1 # Food type
                    clr = fc1 # Color
                    ga = 1  # Growth amount
                else:
                    ft = 2
                    clr = fc2
                    ga = 2
                
                self.fds.append({'pos': fp, 'color': clr, 'growth': ga, 'type': ft})
                break

    def check_food_eaten(self):
        hp = self.sgmts[0] # Head position
        efi = -1 # Eaten food index

        for idx, f_item in enumerate(self.fds):
            if f_item['pos'] == hp:
                self.pg += f_item['growth']
                # Score is updated when pending_growth is processed in move_snake
                efi = idx
                break
        
        if efi != -1:
            del self.fds[efi]
            self.create_food()


    def check_collisions(self):
        hx, hy = self.sgmts[0]

        # Boundary collision
        if not (0 <= hx < self.gwd and 0 <= hy < self.ght):
            self.gor = "You hit the wall!"
            return True

        # Self-collision (check if head collides with any other segment)
        if (hx, hy) in self.sgmts[1:]:
            self.gor = "You ran into yourself!"
            return True

        return False

    def draw_elements(self):
        self.cv.delete(tk.ALL) # Clear previous drawings

        # Draw snake
        for sx, sy in self.sgmts: # sx, sy: snake x, snake y
            self.cv.create_rectangle(
                sx * sz, sy * sz,
                (sx + 1) * sz, (sy + 1) * sz,
                fill=sc, outline=bgc  # Outline to distinguish segments
            )
        
        # Draw head with a slightly different look (optional)
        if self.sgmts:
            hx_head, hy_head = self.sgmts[0]
            self.cv.create_rectangle(
                hx_head * sz, hy_head * sz,
                (hx_head + 1) * sz, (hy_head + 1) * sz,
                fill="#2980B9", outline=bgc # Darker blue for head
            )

        # Draw food
        for f_item in self.fds:
            fx_food, fy_food = f_item['pos']
            self.cv.create_oval( # Using oval for food
                fx_food * sz, fy_food * sz,
                (fx_food + 1) * sz, (fy_food + 1) * sz,
                fill=f_item['color'], outline=f_item['color']
            )
        
        # Display current score (length)
        self.cv.create_text(
            gw - 10, 10,
            text=f"Length: {self.scr}", 
            anchor="ne", fill=tc, font=("Arial", 12, "bold")
        )


    def display_game_over(self):
        """
        Displays the game over message on the canvas, including score and game time.
        """
        self.cv.delete(tk.ALL) # Clear game elements
        
        et = time.time() # End time
        gd = round(et - self.st, 2) # Game duration

        # Determine the main game over message
        if self.scr >= msl: # If ended due to reaching max length
            main_msg = self.gor 
        elif self.gor: # If ended due to other collisions
            main_msg = f"Game Over!\n{self.gor}"
        else: # Other unknown reasons - fallback
            main_msg = "Game Over!"


        self.cv.create_text(
            gw / 2, gh / 2 - 60,
            text=main_msg,
            fill=tc, font=("Arial", 20, "bold"), justify=tk.CENTER
        )
        self.cv.create_text(
            gw / 2, gh / 2,
            text=f"Final Length: {self.scr}",
            fill=tc, font=("Arial", 16)
        )
        self.cv.create_text(
            gw / 2, gh / 2 + 30,
            text=f"Game Time: {gd} seconds",
            fill=tc, font=("Arial", 16)
        )
        self.cv.create_text(
            gw / 2, gh / 2 + 80,
            text="Press any Arrow Key to Play Again",
            fill=tc, font=("Arial", 12, "italic")
        )
        # Bind keys to restart the game
        self.m.bind("<Left>", lambda e: self.restart_game_handler(e))
        self.m.bind("<Right>", lambda e: self.restart_game_handler(e))
        self.m.bind("<Up>", lambda e: self.restart_game_handler(e))
        self.m.bind("<Down>", lambda e: self.restart_game_handler(e))

    def restart_game_handler(self, event_data): # event_data for event
        """Handles key press to restart the game after game over."""
        # Unbind restart handlers to prevent multiple restarts from one key press
        self.m.unbind("<Left>")
        self.m.unbind("<Right>")
        self.m.unbind("<Up>")
        self.m.unbind("<Down>")
        
        # Re-bind game control keys
        self.m.bind("<Left>", lambda e: self.change_direction("Left"))
        self.m.bind("<Right>", lambda e: self.change_direction("Right"))
        self.m.bind("<Up>", lambda e: self.change_direction("Up"))
        self.m.bind("<Down>", lambda e: self.change_direction("Down"))
        
        self.start_game()


if __name__ == "__main__":
    rt = tk.Tk() # Root window
    gm = SnakeGame(rt) # Game instance
    rt.mainloop()
