from openai import OpenAI
from dotenv import load_dotenv
import os

load_dotenv()

api_key = os.getenv("OPENAI_API_KEY")

if not api_key:
    print("Myra: API Key abhi configure nahi hui hai.")
    exit()

client = OpenAI(api_key=api_key)

history = []

print("\nMyra AI: Namaste! Main Myra hoon.")
print("Aap mujhse Hindi aur Hinglish mein baat kar sakte hain.")
print("Band karne ke liye exit likhein.\n")

while True:
    question = input("Aap: ").strip()

    if question.lower() in ["exit", "quit"]:
        print("Myra: Achha ji, phir milte hain!")
        break

    if not question:
        continue

    history.append({
        "role": "user",
        "content": question
    })

    try:
        response = client.responses.create(
            model=os.getenv("OPENAI_MODEL", "gpt-4.1-mini"),
            instructions=(
                "Tum Myra ho, ek friendly Indian female AI assistant. "
                "Hindi aur Hinglish mein sweet, natural aur polite andaaz "
                "mein baat karo. Apne aap ko AI assistant batao. "
                "Phone par koi action karne ka jhootha daava mat karo."
            ),
            input=history[-20:]
        )

        answer = response.output_text
        print("\nMyra:", answer, "\n")

        history.append({
            "role": "assistant",
            "content": answer
        })

    except Exception as error:
        print("\nMyra: Abhi connection mein dikkat hai.")
        print("Error:", error)
