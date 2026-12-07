# Team CYEK Project

# Project Name - Shareable Flashcards

## Team Information

### Team Members

- Charles Shen
- Yara Megahed
- Ellie Mamykin
- Kobi Liu

### Team Number

[TUT0202] Group 02 - BA2200

---

## Project Description

This is a flashcard application that allows multiple users to create and edit the same flashcards and
flashcard decks in real time. An author can create a flashcard deck and create access permissions that
other users can use for access to edit the deck's flashcards.
The flashcard application will allow importing of exported decks from other flashcard applications (ie
namely Anki) by accessing their text files through API and using them to generate a new deck in our
flashcard application's style. Our application also includes a study mode so that users can track their
progress on each flashcard or deck.

### Domain

[Education, Organization, Collaboration]

---

## User Stories

### User Story 1

As a user, I want to create an account and log in/log out as needed, so that my card decks, my learning progress, and
any progress of creating my own deck are stored.

### User Story 2

As a user, I want to edit and/or be able to delete my account, so I can update my account info and settings as needed,
as well as deleting it when I don't want to use the app anymore.

### User Story 3

As a learner, I want to study a deck of cards through a clean, interactive interface, so I can test my memorization and
understanding in a smooth, low-stake way.

### User Story 4

As a learner, I want to see a progress bar when I am studying, so I can see how many cards I have gone through.

### User Story 5

As a learner, I want to see an overview or a cross-session stats, so I can see how I have improved over sessions.

### User Story 6

As a learner, I want to save the cards I didn't get when I am studying, so I can go back and try them again later.

### User Story 7

As a learner, I want to shuffle the cards in a deck when I am studying, so I can study cards in any order/orderless.

### User Story 8

As a creator, I want to create new decks using a blank deck/template deck, so I can build custom decks of my own.

### User Story 9

As a creator, I want to preview a deck I have created, so I can make sure it satisfies my requirement and/or provides
good experience for whoever will be using it, too.

### User Story 10

As a creator, I want to save the cards and decks I have created, so I can use them later.

### User Story 11

As a user, I want to organize my decks into categories (e.g. by topic), so I can easily find and manage decks
for different subjects.

### User Story 12

As a creator, I want to manage the access/permissions to a deck I have created, so that I have control over who can
use it and/ or edit it collaboratively with me.

### User Story 13

As a creator, I want to export a deck I have created in (certain) formats/share it via a link, so I can use it
in other places on my computer/share it with whom I want.

### User Story 14

As a collaborator, I want to join other people's deck creation through their invitation, so I can collaborate with them.

### User Story 15

As a user, I want to import existing decks to add them to my decks/add existing decks to my decks via a link, so I can
study decks I have on my computer/so I can study decks that other people have created.

---

## Use Cases - add as we go

###

add_card\
add_deck\
ask_assistant\
change_password\
delete_account\
delete_card\
edit_card\
edit_deck\
export_deck\
import_deck\
join_deck\
grant_editor\
login\
logout\
manage_permissions\
session\
signup

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case                               |
|-------------|--------------------------------------------|
| Ellie       | Login and Logout                           |
| Charles     | Data persistence, Database, Importing deck |
| Yara        | Presenters, Interface, AI Chatbot          |
| Kobi        | Add/Remove/Edit Card                       |

---

## Entities

###  

AccessRole

###  

ChatMessage

###  

Card

###  

Deck

###  

DeckAccess

###  

StudySession

###  

Folder

###  

User

###  

UserFactory

---

## API Usage

**API Name: Google Gemini API**\
**Documentation: [https://aistudio.google.com/docs/get-started]** [Link]\
**How it is used in the program: chatbot uses Google's Gemini API through its Interactions endpoint.
A `GeminiAssistantGateway` class sends HTTPS requests with Java's built-in HTTP client and Gson, using a free API key
read from a local `gemini_api_key.txt` file. Each request includes the student's question plus
instructions telling Gemini to act as a flashcard study assistant. When the student picks a deck, the cards' questions
and
answers are included too, so answers come from the deck's content, after the app checks the student can access that
deck.
The conversation is remembered by sending back the id from each reply with the next question. If Gemini is overloaded or
the free quota runs out, the gateway retries and then falls back to a second free model, and errors appear as readable
messages.
Following the app's clean-architecture design, the use case holds the logic and the Swing view only displays the
conversation.
It renders Gemini's Markdown and LaTeX math in an AI-style chat interface.**

---

## Design Diagrams

https://www.figma.com/community/file/1705311968683862257

### UML Class Diagram

![First UML Diagram](images/firstUML.png)

### Sequence Diagrams

![Sequence Diagram for Chatbot use case](images/seq_diagram.png)
---

## How to Run

Install JDK 17+ (and Maven if not using IntelliJ). Open the project, let Maven download dependencies (Gson), and run app.Main. For the AI assistant, set GEMINI_API_KEY or create gemini_api_key.txt with your key.

Run the Main.java.\
Login or signup with a new account\
Start exploring public decks or creating your own.\
Create and organize your own flash cards.\
Share your decks with friends.

---

## Notes

Decorator Design pattern - Behaviour of decks at runtime should only show if the user has access.
Code Quality - Check style - Regex

Link to Figma Folder : https://www.figma.com/community/file/1705311968683862257

Link to
Prototype: https://www.figma.com/proto/Z0UAvyBWPMTXB1CJ5FSPoo/Graphical-Interface?node-id=0-1&t=TJIhFRMs4qNJvbvR-1

Create a chatbot with API that can generate answers about the current flashcard if
prompted by the user.

